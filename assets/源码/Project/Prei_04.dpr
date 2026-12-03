program Prei_04;

uses
  Forms,
  Rei_04 in 'REI_04.PAS' {Rei40_04};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_04, Rei40_04);
  Application.Run;
end.
