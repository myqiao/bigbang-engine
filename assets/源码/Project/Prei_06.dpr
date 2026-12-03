program Prei_06;

uses
  Forms,
  Rei_06 in 'REI_06.PAS' {Rei40_06};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_06, Rei40_06);
  Application.Run;
end.
