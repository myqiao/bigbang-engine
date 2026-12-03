program Prei_12;

uses
  Forms,
  Rei_12 in 'REI_12.PAS' {Rei40_12};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_12, Rei40_12);
  Application.Run;
end.
